-- Seed sample shipment data for testing
USE delivery_system;

INSERT INTO shipments (shipment_id, customer_name, otp_code, status) VALUES
('SHP001', 'John Doe', '123456', 'Pending'),
('SHP002', 'Jane Smith', '789012', 'In-Transit'),
('SHP003', 'Robert Johnson', '345678', 'Pending'),
('SHP004', 'Emily Davis', '901234', 'In-Transit'),
('SHP005', 'Michael Brown', '567890', 'Pending'),
('SHP006', 'Sarah Wilson', '234567', 'Delivered'),
('SHP007', 'David Martinez', '890123', 'Pending'),
('SHP008', 'Lisa Anderson', '456789', 'In-Transit'),
('SHP009', 'James Taylor', '012345', 'Pending'),
('SHP010', 'Jennifer White', '678901', 'Pending');
