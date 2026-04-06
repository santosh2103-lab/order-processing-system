package com.example.aws.controller;

import com.example.aws.entity.Order;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import software.amazon.awssdk.services.sqs.SqsClient;
import software.amazon.awssdk.services.sqs.model.SendMessageRequest;

@RestController
@RequestMapping("/api/orders")
public class OrderController {


    private final SqsClient sqsClient;
    private final String queueUrl = "https://sqs.us-east-1.amazonaws.com/123456789/OrderQueue";

    public OrderController(SqsClient sqsClient){
        this.sqsClient = sqsClient;
    }

    @PostMapping
    public String createOrder(@RequestBody Order order) {
        // Send to SQS for asynchronous processing
        sqsClient.sendMessage(SendMessageRequest.builder()
                        .queueUrl(queueUrl)
                        .messageBody(order.getOrderId())
                        .build());
        return "Order " + order.getOrderId() + " is being processed!";
    }
}
