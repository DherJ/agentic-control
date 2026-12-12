package com.agentworkspace.workflow;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Testcontainers(disabledWithoutDocker = true)
class StepExecutionRepositoryTest {
    @Container
    private static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:16-alpine");

    @DynamicPropertySource
    static void databaseProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
        registry.add("spring.datasource.username", POSTGRES::getUsername);
        registry.add("spring.datasource.password", POSTGRES::getPassword);
    }

    @Autowired private JdbcTemplate jdbc;
    @Autowired private PlatformTransactionManager transactionManager;
    @Autowired private StepExecutionRepository executions;

    @Test
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    void workflowStepsKeepTheirDefinitionAvailableAfterRepositoryTransaction() {
        UUID userId = UUID.randomUUID();
        UUID projectId = UUID.randomUUID();
        UUID workflowId = UUID.randomUUID();
        UUID definitionId = UUID.randomUUID();
        UUID stepDefinitionId = UUID.randomUUID();
        UUID stepExecutionId = UUID.randomUUID();

        TransactionTemplate transaction = new TransactionTemplate(transactionManager);
        transaction.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
        transaction.executeWithoutResult(status -> {
            jdbc.update("insert into agent_workspace.app_user (id, username, password_hash, role) values (?, ?, ?, ?)",
                    userId, "step-test-" + userId, "unused", "USER");
            jdbc.update("insert into agent_workspace.project (id, owner_id, name) values (?, ?, ?)",
                    projectId, userId, "step-test");
            jdbc.update("insert into agent_workspace.workflow (id, project_id, title, raw_request, status, created_by) values (?, ?, ?, ?, ?, ?)",
                    workflowId, projectId, "step-test", "request", "DRAFT", userId);
            jdbc.update("insert into agent_workspace.workflow_definition (id, definition_key, definition_version, name, definition_json, checksum, published_at) values (?, ?, ?, ?, '{}'::jsonb, ?, now())",
                    definitionId, "step-test-" + definitionId, "1", "step-test", "checksum");
            jdbc.update("insert into agent_workspace.step_definition (id, workflow_definition_id, step_key, phase_key, kind, config_json) values (?, ?, ?, ?, ?, '{}'::jsonb)",
                    stepDefinitionId, definitionId, "analysis", "planning", "AGENT");
            jdbc.update("insert into agent_workspace.step_execution (id, workflow_id, step_definition_id, iteration_number, status) values (?, ?, ?, 1, 'PENDING')",
                    stepExecutionId, workflowId, stepDefinitionId);
        });

        StepExecution step = executions.findWithDefinitionByWorkflowId(workflowId).getFirst();
        StepExecution individualStep = executions.findWithDefinitionById(stepExecutionId).orElseThrow();

        assertEquals("analysis", step.getDefinition().getStepKey());
        assertEquals("AGENT", individualStep.getDefinition().getKind());
        assertEquals("analysis", individualStep.getDefinition().getStepKey());
    }
}
