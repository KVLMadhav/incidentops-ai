# Kafka consumer lag and stuck partitions

## Symptoms
Notifications arrive late. Consumer group lag grows on one or more partitions of the incident topic.

## Diagnosis
Describe the consumer group and find partitions with no recent commits. Check for a poison message that keeps failing and is retried.

## Mitigation
Confirm the dead letter topic receives the failing record, then replay it after fixing the cause. Restart a stuck consumer instance.
