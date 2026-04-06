package com.example.aws.lambda;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.SQSEvent;
import com.example.aws.OrderProcessingSystemApplication;
import com.example.aws.entity.Order;
import com.example.aws.service.OrderWorker;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.boot.SpringApplication;
import org.springframework.context.ApplicationContext;

public class OrderHandler implements RequestHandler<SQSEvent, String> {

    // Start the Spring context statically so it only boots once per Lambda container
    private static final ApplicationContext springContext;
    private final ObjectMapper objectMapper = new ObjectMapper();

    static {
        springContext = SpringApplication.run(OrderProcessingSystemApplication.class);
    }

    @Override
    public String handleRequest(SQSEvent event, Context context) {
        // Grab your worker from the Spring Context
        OrderWorker worker = springContext.getBean(OrderWorker.class);

        // Process every SQS message Lambda hands us
        for (SQSEvent.SQSMessage message : event.getRecords()) {
            try {
                // 1. Convert the JSON payload into an Order object
                Order order = objectMapper.readValue(message.getBody(), Order.class);

                // 2. Save it to DynamoDB
                worker.saveOrder(order);

                // 3. Trigger Step Functions and S3
                worker.processOrder(order.getOrderId());

                context.getLogger().log("Successfully processed order: " + order.getOrderId());
            } catch (Exception e) {
                context.getLogger().log("Failed to process message: " + e.getMessage());
            }
        }
        return "Success";
    }
}