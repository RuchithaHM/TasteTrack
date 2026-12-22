package com.tastetrack.model;

/**
 * Represents a hostel managed within TasteTrack.
 */
public class Hostel {
    private String id;
    private String code;
    private String name;
    private String location;

    public Hostel() {
    }

    public Hostel(String id, String code, String name, String location) {
        this.id = id;
        this.code = code;
        this.name = name;
        this.location = location;
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getCode() {
        return code;
    }

    public void setCode(String code) {
        this.code = code;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getLocation() {
        return location;
    }

    public void setLocation(String location) {
        this.location = location;
    }

    @Override
    public String toString() {
        return name + " (" + code + ")";
    }
}
