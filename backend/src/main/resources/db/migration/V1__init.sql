CREATE TABLE orders (
    order_id VARCHAR(255) PRIMARY KEY,
    driver_id VARCHAR(255),
    pickup_lat DOUBLE PRECISION NOT NULL,
    pickup_lng DOUBLE PRECISION NOT NULL,
    delivery_lat DOUBLE PRECISION NOT NULL,
    delivery_lng DOUBLE PRECISION NOT NULL,
    status VARCHAR(255) NOT NULL,
    created_at TIMESTAMP NOT NULL,
    assigned_at TIMESTAMP,
    delivered_at TIMESTAMP
);

CREATE TABLE delivery_history (
    order_id VARCHAR(255) PRIMARY KEY,
    driver_id VARCHAR(255) NOT NULL,
    total_distance DOUBLE PRECISION NOT NULL,
    total_time BIGINT NOT NULL,
    average_speed DOUBLE PRECISION NOT NULL,
    started_at TIMESTAMP NOT NULL,
    delivered_at TIMESTAMP NOT NULL
);

CREATE TABLE route_points (
    id BIGSERIAL PRIMARY KEY,
    order_id VARCHAR(255) NOT NULL,
    latitude DOUBLE PRECISION NOT NULL,
    longitude DOUBLE PRECISION NOT NULL,
    timestamp TIMESTAMP NOT NULL
);

CREATE INDEX idx_route_points_order_id ON route_points(order_id);
