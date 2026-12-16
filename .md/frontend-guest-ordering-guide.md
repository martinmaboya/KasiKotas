# Frontend Guide — Guest Ordering & Order Tracking

## Overview

Two features are live on the backend:

1. **Guest ordering** — a customer can place an order without an account
2. **Order tracking** — anyone can track an order using only the order number

Both endpoints are public — no JWT token needed.

The guest checkout flow is identical to the authenticated flow:
- Same menu, same cart, same extras and sauces
- Same delivery or collection choice
- R5 delivery fee, free for collection
- Same promo code support
- Same daily limit protection
- Same sold-out error messages

---

## 1. Guest vs Logged-in Checkout Decision

At checkout, detect whether the user is logged in and show the right flow:

```js
const isLoggedIn = !!localStorage.getItem('token');

if (isLoggedIn) {
  // Use existing POST /api/orders with Authorization header
  // Nothing changes here
} else {
  // Show guest checkout form
  // Use POST /api/orders/guest/place — no token needed
}
```

The existing authenticated checkout is completely unchanged.

---

## 2. Guest Checkout Form

Before submitting the order, collect these details from the guest:

**Required:**
- Full name
- Phone number
- Delivery or Collection choice

**Optional:**
- Email address (if provided, they get an email when order is ready)

**Show delivery fee clearly:**
- If DELIVERY selected → "Delivery fee: R5.00"
- If COLLECTION selected → "Collection: Free"

---

## 3. Place Guest Order

### Endpoint

```
POST /api/orders/guest/place
Content-Type: application/json
No Authorization header
```

### Request body

```json
{
  "guestName": "Sipho Dlamini",
  "guestPhone": "0712345678",
  "guestEmail": "sipho@gmail.com",
  "deliveryMethod": "DELIVERY",
  "deliveryAddress": "123 Main Road, Cape Town",
  "promoCode": "SAVE10",
  "scheduledDeliveryTime": null,
  "items": [
    {
      "productId": 3,
      "quantity": 2,
      "customizationNotes": "No onions",
      "selectedExtrasJson": "[{\"id\":1,\"quantity\":1,\"price\":5.0}]",
      "selectedSaucesJson": "[{\"id\":2}]"
    }
  ]
}
```

**Required fields:** `guestName`, `guestPhone`, `guestEmail`, `items`

**Optional fields:** `deliveryAddress`, `promoCode`, `scheduledDeliveryTime`

**deliveryMethod values:** `COLLECTION` (free) or `DELIVERY` (R5 fee added by backend)

**Payment method:** Always COD — do not send a paymentMethod field

**Pricing is calculated by the backend** — subtotal + R5 delivery if DELIVERY, minus discount if promo code applied.

---

### Response (201 Created)

```json
{
  "orderNumber": "KK-20241022-4821",
  "guestName": "Sipho Dlamini",
  "totalAmount": 95.00,
  "status": "PENDING",
  "trackingUrl": "/api/orders/track/KK-20241022-4821",
  "orderDate": "2026-10-22T18:45:00"
}
```

---

### axios example

```js
const placeGuestOrder = async (cartItems, guestDetails) => {
  try {
    const response = await axios.post('/api/orders/guest/place', {
      guestName: guestDetails.name,
      guestPhone: guestDetails.phone,
      guestEmail: guestDetails.email || null,
      deliveryMethod: guestDetails.deliveryMethod,  // 'DELIVERY' or 'COLLECTION'
      deliveryAddress: guestDetails.deliveryMethod === 'DELIVERY'
        ? guestDetails.address
        : null,
      promoCode: guestDetails.promoCode || null,
      items: cartItems.map(item => ({
        productId: item.product.id,
        quantity: item.quantity,
        customizationNotes: item.notes || null,
        selectedExtrasJson: item.extras?.length
          ? JSON.stringify(item.extras)
          : null,
        selectedSaucesJson: item.sauces?.length
          ? JSON.stringify(item.sauces)
          : null,
      }))
    });

    // Save order number so the guest can track later
    localStorage.setItem('guestOrderNumber', response.data.orderNumber);

    return response.data;

  } catch (err) {
    const message = err.response?.data?.message ?? 'Something went wrong.';
    throw new Error(message);
  }
};
```

---

### Success screen after order placed

```
Your order has been placed!

Order number: KK-20241022-4821

Save this number to track your order.

Payment: Cash on Delivery

[Track my order]   [Back to menu]
```

If the guest provided an email, add:
```
A confirmation will be sent to sipho@gmail.com when your order is ready.
```

---

### Frontend validation before submitting

- `guestName` — required, minimum 2 characters
- `guestPhone` — required
- `guestEmail` — required, must be a valid email format
- `items` — at least one item with quantity > 0
- `deliveryAddress` — required only when deliveryMethod is DELIVERY

---

## 4. Delivery Fee Display

The backend calculates the fee — always show the breakdown to the guest before they confirm:

```js
const deliveryFee = deliveryMethod === 'DELIVERY' ? 5.00 : 0.00;
const total = subtotal + deliveryFee - discount;
```

Show it clearly:

```
Subtotal:       R90.00
Delivery fee:   R5.00
Discount:       -R0.00
Total:          R95.00
```

---

## 5. Order Ready Email

If the guest provided their email address, the backend automatically sends them the same "order ready" email that authenticated users receive when admin marks the order as READY.

If they did not provide an email, no email is sent — the order number is their only way to track.

**Make email required and clearly labelled:**

```
Email address *
[                              ]
We'll notify you when your order is ready.
```

---

## 6. Order Tracking

### Endpoint

```
GET /api/orders/track/{orderNumber}
No Authorization header
```

### Example

```
GET /api/orders/track/KK-20241022-4821
```

### Response (200 OK)

```json
{
  "orderNumber": "KK-20241022-4821",
  "status": "PROCESSING",
  "orderDate": "2026-10-22T18:45:00",
  "totalAmount": 95.00,
  "deliveryMethod": "DELIVERY",
  "items": [
    {
      "productName": "Classic Kota",
      "quantity": 2,
      "priceAtTimeOfOrder": 45.00
    }
  ]
}
```

No user details, no payment details, no bank details — intentional for security.

### Response when not found (404)

```json
{
  "message": "Order not found",
  "code": "NOT_FOUND"
}
```

### axios example

```js
const trackOrder = async (orderNumber) => {
  try {
    const response = await axios.get(`/api/orders/track/${orderNumber}`);
    return response.data;
  } catch (err) {
    if (err.response?.status === 404) {
      throw new Error('Order not found. Please check your order number.');
    }
    throw new Error('Could not load order. Please try again.');
  }
};
```

---

## 7. Order Status Values

| Status | Display label | Colour |
|---|---|---|
| `PENDING` | Order received | Amber |
| `PROCESSING` | Being prepared | Blue |
| `READY` | Ready for collection / Out for delivery | Green |
| `OUT_FOR_DELIVERY` | On the way | Blue |
| `DELIVERED` | Delivered | Green |
| `COLLECTED` | Collected | Green |
| `CANCELLED` | Cancelled | Red |

---

## 8. Tracking Page Route

```jsx
// Add to your router
<Route path="/track/:orderNumber" element={<OrderTrackingPage />} />
```

```jsx
// OrderTrackingPage.jsx
import { useParams } from 'react-router-dom';
import { useEffect, useState } from 'react';
import axios from 'axios';

const OrderTrackingPage = () => {
  const { orderNumber } = useParams();
  const [order, setOrder] = useState(null);
  const [error, setError] = useState(null);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    axios.get(`/api/orders/track/${orderNumber}`)
      .then(res => setOrder(res.data))
      .catch(err => {
        if (err.response?.status === 404) {
          setError('Order not found. Please check your order number.');
        } else {
          setError('Could not load order. Please try again.');
        }
      })
      .finally(() => setLoading(false));
  }, [orderNumber]);

  if (loading) return <p>Loading...</p>;
  if (error)   return <p>{error}</p>;

  return (
    <div>
      <h2>Order {order.orderNumber}</h2>
      <p>Status: {order.status}</p>
      <p>Delivery: {order.deliveryMethod}</p>
      <p>Total: R{order.totalAmount}</p>
      <ul>
        {order.items.map((item, i) => (
          <li key={i}>{item.productName} x{item.quantity} — R{item.priceAtTimeOfOrder} each</li>
        ))}
      </ul>
    </div>
  );
};
```

---

## 9. Track from localStorage (returning guest)

```js
const savedOrderNumber = localStorage.getItem('guestOrderNumber');

if (savedOrderNumber) {
  // Show "Track your last order" prompt with the saved number
}
```

---

## 10. Error Handling

Guest order errors use the same shape as all other endpoints:

```json
{
  "message": "Sorry, we are sold out today. Please try again tomorrow.",
  "code": "ORDER_LIMIT_EXCEEDED",
  "path": "/api/orders/guest/place"
}
```

Display `error.message` directly — same approach as authenticated order errors.

---

## Summary

| Feature | Endpoint | Auth | Notes |
|---|---|---|---|
| Place guest order | `POST /api/orders/guest/place` | None | COD only, R5 delivery fee |
| Track any order | `GET /api/orders/track/{orderNumber}` | None | Works for guest and logged-in |
| Place authenticated order | `POST /api/orders` | JWT | Unchanged |

Guests get the same order ready email as registered users — as long as they provide their email at checkout.
