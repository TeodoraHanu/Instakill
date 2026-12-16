import json
import os
import sys
import pika
import requests

RABBITMQ_HOST = os.getenv("RABBITMQ_HOST", "localhost")
RABBITMQ_PORT = int(os.getenv("RABBITMQ_PORT", "5672"))
RABBITMQ_USER = os.getenv("RABBITMQ_USER", "guest")
RABBITMQ_PASS = os.getenv("RABBITMQ_PASS", "guest")
QUEUE_NAME = os.getenv("RABBITMQ_QUEUE", "like_events")
NTFY_TOPIC = os.getenv("NTFY_TOPIC", "instakill-likes-acs-2026")


def send_ntfy_notification(message_text: str) -> None:
    url = f"https://ntfy.sh/{NTFY_TOPIC}"
    try:
        response = requests.post(
            url,
            data=message_text.encode("utf-8"),
            headers={
                "Title": "Instakill - New Like!",
                "Tags": "heart,bell"
            },
            timeout=10,
        )
        print(f"[ntfy] Sent notification to {url} -> HTTP {response.status_code}")
    except requests.RequestException as exc:
        print(f"[ntfy] Error sending notification: {exc}", file=sys.stderr)


def on_message(ch, method, properties, body):
    raw_message = body.decode("utf-8")
    print(f"[rabbitmq] Received message: {raw_message}")

    try:
        payload = json.loads(raw_message)
        post_id = payload.get("postId", "unknown")
        user_id = payload.get("userId", "unknown")
        occurred_at = payload.get("occurredAt", "")
        notification_text = f"User {user_id} liked post {post_id}" + (f" at {occurred_at}" if occurred_at else "")
    except json.JSONDecodeError:
        notification_text = f"New like event received: {raw_message}"

    send_ntfy_notification(notification_text)
    ch.basic_ack(delivery_tag=method.delivery_tag)


def main():
    credentials = pika.PlainCredentials(RABBITMQ_USER, RABBITMQ_PASS)
    parameters = pika.ConnectionParameters(
        host=RABBITMQ_HOST,
        port=RABBITMQ_PORT,
        credentials=credentials,
    )

    print(f"[*] Connecting to RabbitMQ at {RABBITMQ_HOST}:{RABBITMQ_PORT}...")
    connection = pika.BlockingConnection(parameters)
    channel = connection.channel()
    channel.queue_declare(queue=QUEUE_NAME, durable=True)
    channel.basic_qos(prefetch_count=1)
    channel.basic_consume(queue=QUEUE_NAME, on_message_callback=on_message)

    print(f"[*] Listening for messages on queue '{QUEUE_NAME}'.")
    print(f"[*] Open https://ntfy.sh/{NTFY_TOPIC} in your browser to see live notifications.")
    print("[*] Press Ctrl+C to stop.\n")

    try:
        channel.start_consuming()
    except KeyboardInterrupt:
        print("\n[*] Stopping consumer...")
        channel.stop_consuming()
    finally:
        connection.close()


if __name__ == "__main__":
    main()