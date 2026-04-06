package com.example.aws.service;

import com.example.aws.entity.Order;
import org.springframework.stereotype.Service;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.enhanced.dynamodb.DynamoDbEnhancedClient;
import software.amazon.awssdk.enhanced.dynamodb.DynamoDbTable;
import software.amazon.awssdk.enhanced.dynamodb.Key;
import software.amazon.awssdk.enhanced.dynamodb.TableSchema;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;
import software.amazon.awssdk.services.sfn.SfnClient;
import software.amazon.awssdk.services.sfn.model.StartExecutionRequest;

@Service
public class OrderWorker {

    private final SfnClient sfnClient;
    private final S3Client s3Client;
    private final DynamoDbTable<Order> orderTable;
    private final String stateMachineArn; // Use a final variable for safety

    public OrderWorker(SfnClient sfnClient, S3Client s3Client, DynamoDbEnhancedClient enhancedClient) {
        this.sfnClient = sfnClient;
        this.s3Client = s3Client;

        // 1. Initialize the Table (Correctly matches your -v2 table)
        this.orderTable = enhancedClient.table("orders-table-v2", TableSchema.fromBean(Order.class));

        // 2. Initialize the ARN from Environment Variables
        // This is much more reliable in Lambda than @Value
        this.stateMachineArn = System.getenv("STATE_MACHINE_ARN");
    }

    public void saveOrder(Order order) {
        orderTable.putItem(order);
    }

    public Order getOrderById(String orderId) {
        Key key = Key.builder().partitionValue(orderId).build();
        return orderTable.getItem(r -> r.key(key));
    }

    public void deleteOrder(String orderId) {
        Key key = Key.builder().partitionValue(orderId).build();
        orderTable.deleteItem(r -> r.key(key));
    }

    public void processOrder(String orderId) {
        // 3. Start Step Function Workflow
        // Added a check to prevent the 'Invalid ARN' error if the variable is missing
        if (stateMachineArn == null || stateMachineArn.isEmpty()) {
            throw new RuntimeException("STATE_MACHINE_ARN environment variable is not set!");
        }

        sfnClient.startExecution(StartExecutionRequest.builder()
                .stateMachineArn(stateMachineArn)
                .input("{ \"orderId\": \"" + orderId + "\"}")
                .build()
        );

        // 4. Save a Receipt to S3 (Correctly matches your -v2 bucket)
        s3Client.putObject(PutObjectRequest.builder()
                .bucket("santosh-order-logs-2026-v2")
                .key("logs/" + orderId + ".txt")
                .build(), RequestBody.fromString("Order Processed Successfully: " + orderId));
    }
}