package com.IvaBagba.EventideApi.Models;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

@Data
@Table(name = "events")
@Entity

@ToString(exclude = {"usuariosApuntados"})
@EqualsAndHashCode(exclude = {"usuariosApuntados"})

public class EventideEvent {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String eventName;
    private String eventDesc;

    @Column(nullable = false)
    private LocalDate eventDate;
    @Column(nullable = false)
    private LocalTime eventTime;

    @Column(nullable = false)
    private String eventLocation;

    @Column(nullable = false)
    @Enumerated(EnumType.STRING)
    private EventStatus eventStatus;

    @Column(nullable = false)
    @ElementCollection
    @Enumerated(EnumType.STRING)
    private List<CursosTags> cursosTags;

    @ManyToMany(mappedBy = "eventosApuntados")
    private List<EventideUser> usuariosApuntados = new ArrayList<>();
}
