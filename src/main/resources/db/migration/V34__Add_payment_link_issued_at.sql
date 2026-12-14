-- A bill can be issued more than once for one order: the customer retries from the
-- order page, or the seller re-issues a link for an unpaid order. Track when the
-- current bill was issued so the payment window, the reminder and the auto-cancel
-- all start from the latest link instead of from order creation.
ALTER TABLE orders ADD COLUMN payment_link_issued_at TIMESTAMP;
