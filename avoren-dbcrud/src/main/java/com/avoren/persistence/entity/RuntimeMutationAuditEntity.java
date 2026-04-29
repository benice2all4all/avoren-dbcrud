package com.avoren.persistence.entity;

import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Lob;
import jakarta.persistence.Table;

@Entity
@Table(name = "runtime_mutation_audit")
public class RuntimeMutationAuditEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Instant createdAt;

    @Column(nullable = false)
    private String editorId;

    @Column(nullable = false)
    private String mutationType;

    @Column(nullable = false)
    private boolean executed;

    @Column(nullable = false)
    private boolean simulated;

    @Column(nullable = false)
    private int targetCount;

    @Column(nullable = false)
    private String objectName;

    private String connectorType;

    private String transactionPolicy;

    @Lob
    @Column(nullable = false)
    private String sqlPreview;

    @Lob
    @Column(nullable = false)
    private String valuesJson;

    @Lob
    @Column(nullable = false)
    private String matchCriteriaJson;

    @Lob
    @Column(nullable = false)
    private String warningsJson;

    @Lob
    @Column(nullable = false)
    private String auditMessage;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }

    public String getEditorId() {
        return editorId;
    }

    public void setEditorId(String editorId) {
        this.editorId = editorId;
    }

    public String getMutationType() {
        return mutationType;
    }

    public void setMutationType(String mutationType) {
        this.mutationType = mutationType;
    }

    public boolean isExecuted() {
        return executed;
    }

    public void setExecuted(boolean executed) {
        this.executed = executed;
    }

    public boolean isSimulated() {
        return simulated;
    }

    public void setSimulated(boolean simulated) {
        this.simulated = simulated;
    }

    public int getTargetCount() {
        return targetCount;
    }

    public void setTargetCount(int targetCount) {
        this.targetCount = targetCount;
    }

    public String getObjectName() {
        return objectName;
    }

    public void setObjectName(String objectName) {
        this.objectName = objectName;
    }

    public String getConnectorType() {
        return connectorType;
    }

    public void setConnectorType(String connectorType) {
        this.connectorType = connectorType;
    }

    public String getTransactionPolicy() {
        return transactionPolicy;
    }

    public void setTransactionPolicy(String transactionPolicy) {
        this.transactionPolicy = transactionPolicy;
    }

    public String getSqlPreview() {
        return sqlPreview;
    }

    public void setSqlPreview(String sqlPreview) {
        this.sqlPreview = sqlPreview;
    }

    public String getValuesJson() {
        return valuesJson;
    }

    public void setValuesJson(String valuesJson) {
        this.valuesJson = valuesJson;
    }

    public String getMatchCriteriaJson() {
        return matchCriteriaJson;
    }

    public void setMatchCriteriaJson(String matchCriteriaJson) {
        this.matchCriteriaJson = matchCriteriaJson;
    }

    public String getWarningsJson() {
        return warningsJson;
    }

    public void setWarningsJson(String warningsJson) {
        this.warningsJson = warningsJson;
    }

    public String getAuditMessage() {
        return auditMessage;
    }

    public void setAuditMessage(String auditMessage) {
        this.auditMessage = auditMessage;
    }
}
