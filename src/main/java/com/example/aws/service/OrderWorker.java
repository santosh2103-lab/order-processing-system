package com.example.aws.service;

import org.springframework.stereotype.Service;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;
import software.amazon.awssdk.services.sfn.SfnClient;
import software.amazon.awssdk.services.sfn.model.StartExecutionRequest;


@Service
public class OrderWorker {

    private final SfnClient sfnClient;
    private final S3Client s3Client;

    public OrderWorker(SfnClient sfnClient, S3Client s3Client){
        this.sfnClient = sfnClient;
        this.s3Client = s3Client;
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
                .bucket("santosh-order-logs-2026")
                .key("logs/" + orderId + ".txt")
                .build(), RequestBody.fromString("Order Processed Successfully"));
    }


}
