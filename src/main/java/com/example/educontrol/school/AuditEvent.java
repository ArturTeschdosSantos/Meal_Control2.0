package com.example.educontrol.school;

import java.time.LocalDateTime;
import java.util.UUID;
import jakarta.persistence.*;

@Entity @Table(name="audit_events")
public class AuditEvent {
    @Id @GeneratedValue private UUID id;
    @Column(nullable=false,length=80) private String username;
    @Column(nullable=false,length=80) private String action;
    @Column(nullable=false,length=100) private String entity;
    @Column(length=1000) private String details;
    @Column(nullable=false) private LocalDateTime occurredAt;
    protected AuditEvent() {}
    public AuditEvent(String username,String action,String entity,String details){this.username=username;this.action=action;this.entity=entity;this.details=details;this.occurredAt=LocalDateTime.now();}
    public UUID getId(){return id;} public String getUsername(){return username;} public String getAction(){return action;} public String getEntity(){return entity;} public String getDetails(){return "ALUNO".equals(entity) || "REFEICAO".equals(entity) ? "" : details;} public LocalDateTime getOccurredAt(){return occurredAt;}
}
