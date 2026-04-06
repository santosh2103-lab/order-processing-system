package com.example.aws.service;

import com.example.aws.entity.Order;
import org.springframework.beans.factory.annotation.Value;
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

    // Inject the ARN from application properties or Lambda Environment Variables
    @Value("${aws.stepfunction.arn}")
    private String stepFunctionArn;

    public OrderWorker(SfnClient sfnClient, S3Client s3Client, DynamoDbEnhancedClient enhancedClient){
        this.sfnClient = sfnClient;
        this.s3Client = s3Client;
        // "orders-table" must match the TableName in your SAM template
        this.orderTable = enhancedClient.table("orders-table-v2", TableSchema.fromBean(Order.class));
    }


    // CREATE or UPDATE an order
        public void saveOrder(Order order) {
        orderTable.putItem(order);
    }

    // READ an order by its ID
    public Order getOrderById(String orderId) {
        Key key = Key.builder().partitionValue(orderId).build();
        return orderTable.getItem(r -> r.key(key));
    }

    // DELETE an order
    public void deleteOrder(String orderId) {
        Key key = Key.builder().partitionValue(orderId).build();
        orderTable.deleteItem(r -> r.key(key));
    }

    public void processOrder(String orderId) {
        // 1. Start Step Function Workflow (Payment -> Inventory)
        sfnClient.startExecution(StartExecutionRequest.builder()
                .stateMachineArn("YOUR_STEP_FUNCTION_ARN")
                .input("{ \"orderId\": \"" + orderId + "\"}")
                .build()
        );

        // 2. Save a Receipt to S
        s3Client.putObject(PutObjectRequest.builder()
                .bucket("santosh-order-logs-2026-v2")
                .key("logs/" + orderId + ".txt")
                .build(), RequestBody.fromString("Order Processed Successfully"));
    }


}
