package com.gestcontroller.accesscontrol;

/**
 * Broker-agnostic port for publishing access decision events.
 * The default implementation logs the payload until Kafka, RabbitMQ, SNS or SQS is wired.
 */
public interface DecisionEventTransport {

    void publish(AccessDecisionEvent event);
}
