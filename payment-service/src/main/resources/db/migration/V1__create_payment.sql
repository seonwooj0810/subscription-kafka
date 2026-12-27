CREATE TABLE payment (
	id                 uuid PRIMARY KEY,
	contract_id        uuid        NOT NULL UNIQUE,
	member_id          uuid        NOT NULL,
	payer_phone_number varchar(20) NOT NULL,
	amount             bigint      NOT NULL,
	status             varchar(20) NOT NULL,
	created_at         timestamptz NOT NULL
);

CREATE INDEX payment_member_id_idx ON payment (member_id);

CREATE TABLE outbox_event (
	id           uuid PRIMARY KEY,
	type         varchar(30) NOT NULL,
	contract_id  uuid        NOT NULL,
	status       varchar(20) NOT NULL,
	retry_count  int         NOT NULL,
	created_at   timestamptz NOT NULL,
	processed_at timestamptz
);

CREATE INDEX outbox_event_pending_idx ON outbox_event (created_at) WHERE status = 'PENDING';
