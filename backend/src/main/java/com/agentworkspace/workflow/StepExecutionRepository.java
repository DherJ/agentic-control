package com.agentworkspace.workflow;
import java.util.*;
import org.springframework.data.jpa.repository.JpaRepository;
public interface StepExecutionRepository extends JpaRepository<StepExecution,UUID> {
 List<StepExecution> findByWorkflowId(UUID workflowId);
 @org.springframework.data.jpa.repository.Query("select s from StepExecution s join fetch s.definition where s.id = :id")
 Optional<StepExecution> findWithDefinitionById(@org.springframework.data.repository.query.Param("id") UUID id);
 @org.springframework.data.jpa.repository.Query("select s from StepExecution s join fetch s.definition where s.workflowId = :workflowId")
 List<StepExecution> findWithDefinitionByWorkflowId(@org.springframework.data.repository.query.Param("workflowId") UUID workflowId);
 @org.springframework.data.jpa.repository.Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
 @org.springframework.data.jpa.repository.Query("select s from StepExecution s where s.workflowId = :workflowId")
 List<StepExecution> lockByWorkflowId(@org.springframework.data.repository.query.Param("workflowId") UUID workflowId);
}
