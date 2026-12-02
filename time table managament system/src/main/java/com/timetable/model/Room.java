package com.timetable.model;

import jakarta.persistence.*;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

@Entity
@Table(name = "rooms")
public class Room {

    public enum RoomType {
        LECTURE,
        LAB,
        SEMINAR
    }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank(message = "Room name is required")
    @Column(nullable = false, unique = true)
    private String name;

    private String building;

    @Min(value = 1, message = "Capacity must be at least 1")
    private int capacity = 40;

    @NotNull
    @Enumerated(EnumType.STRING)
    private RoomType roomType = RoomType.LECTURE;

    public Room() {
    }

    public Room(String name, String building, int capacity, RoomType roomType) {
        this.name = name;
        this.building = building;
        this.capacity = capacity;
        this.roomType = roomType;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getBuilding() {
        return building;
    }

    public void setBuilding(String building) {
        this.building = building;
    }

    public int getCapacity() {
        return capacity;
    }

    public void setCapacity(int capacity) {
        this.capacity = capacity;
    }

    public RoomType getRoomType() {
        return roomType;
    }

    public void setRoomType(RoomType roomType) {
        this.roomType = roomType;
    }
}
