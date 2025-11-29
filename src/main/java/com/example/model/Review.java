package com.example.model;

import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "REVIEW")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Review {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long reviewID;

    @ManyToOne
    @JoinColumn(name = "ReviewerID", nullable = false)
    private User reviewer;

    @ManyToOne
    @JoinColumn(name = "TargetID", nullable = false)
    private User target;

    @ManyToOne
    @JoinColumn(name = "TransactionID", nullable = false)
    private Transaction transaction;

    private int rating;

    @Column(length = 1000)
    private String comment;

    private LocalDateTime createdAt;
}
