-- Initial database schema for OrderMe
-- This is a reference schema. Hibernate will manage the actual schema in development.

-- Enable UUID extension
CREATE EXTENSION IF NOT EXISTS "uuid-ossp";

-- Create indexes for performance
CREATE INDEX IF NOT EXISTS idx_users_email ON users(email);
CREATE INDEX IF NOT EXISTS idx_users_role ON users(user_role);
CREATE INDEX IF NOT EXISTS idx_orders_customer ON orders(customer_id);
CREATE INDEX IF NOT EXISTS idx_orders_restaurant ON orders(restaurant_id);
CREATE INDEX IF NOT EXISTS idx_orders_status ON orders(order_status);
CREATE INDEX IF NOT EXISTS idx_payments_reference ON payments(reference);
CREATE INDEX IF NOT EXISTS idx_payments_status ON payments(status);
CREATE INDEX IF NOT EXISTS idx_payments_order ON payments(order_id);

-- Add comments for documentation
COMMENT ON TABLE users IS 'User accounts including customers, restaurant owners, and admins';
COMMENT ON TABLE orders IS 'Customer orders placed at restaurants';
COMMENT ON TABLE payments IS 'Payment transactions for orders';
COMMENT ON TABLE restaurants IS 'Restaurant information and profiles';
