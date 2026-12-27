CREATE TABLE member (
	id           uuid PRIMARY KEY,
	name         varchar(100) NOT NULL,
	phone_number varchar(20)  NOT NULL,
	status       varchar(20)  NOT NULL,
	created_at   timestamptz  NOT NULL
);

CREATE TABLE outbox_event (
	id           uuid PRIMARY KEY,
	type         varchar(30) NOT NULL,
	member_id    uuid        NOT NULL,
	phone_number varchar(20) NOT NULL,
	status       varchar(20) NOT NULL,
	retry_count  int         NOT NULL,
	created_at   timestamptz NOT NULL,
	processed_at timestamptz
);

CREATE INDEX outbox_event_pending_idx ON outbox_event (created_at) WHERE status = 'PENDING';
