package com.wonderla.adapter.data.db.model;

import com.wonderla.adapter.data.db.enums.RequestType;
import jakarta.persistence.*;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;

@Entity
@Table(name = "logs")
@Data
@RequiredArgsConstructor
public class LogsEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    private String reqId;

    private Integer statusCode;

    @Column(name = "request_json", length = 1000000000)
    private String requestJson;

    @CreationTimestamp
    private LocalDateTime requestTime;

    private String source;

    private String target;

    @Column(name = "response_json", length = 1000000000)
    private String responseJson;

    private String errorResponse;

    private long durationInMS;

    private boolean isSync;

    private boolean isModified;

    @Enumerated(EnumType.STRING)
    private RequestType requestType;

    private LocalDateTime responseTime;

    private Integer retryCount;

    private Integer errorCode;

    private LocalDateTime retryRequestTime;

    private LocalDateTime retryResponseTime;

    @Column(name = "modified_request_json", length = 1000000000)
    private String modifiedRequestJson;

}
