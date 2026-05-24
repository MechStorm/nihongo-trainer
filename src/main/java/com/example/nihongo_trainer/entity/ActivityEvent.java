package com.example.nihongo_trainer.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "activity_event")
public class ActivityEvent {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "owner_id", nullable = false)
    private AppUser owner;

    @Column(name = "activity_type", nullable = false, length = 32)
    private String activityType;

    @Column(name = "xp_delta", nullable = false)
    private Integer xpDelta;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    public ActivityEvent() {}

    public ActivityEvent(ActivityType type, int xpDelta) {
        this.activityType = type.name();
        this.xpDelta = xpDelta;
        this.createdAt = LocalDateTime.now();
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getActivityType() { return activityType; }
    public void setActivityType(String activityType) { this.activityType = activityType; }
    public Integer getXpDelta() { return xpDelta; }
    public void setXpDelta(Integer xpDelta) { this.xpDelta = xpDelta; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public AppUser getOwner() { return owner; }
    public void setOwner(AppUser owner) { this.owner = owner; }
}
