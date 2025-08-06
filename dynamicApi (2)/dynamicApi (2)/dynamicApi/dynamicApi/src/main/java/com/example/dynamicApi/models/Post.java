package com.example.dynamicApi.models;

import jakarta.persistence.*;
import java.util.HashSet;
import java.util.Set;

@Entity
@Table(name = "posts")
public class Post {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String title;

    @ManyToMany(mappedBy = "posts")
    private Set<User> users = new HashSet<>();

    // Getters & Setters
    public Long getId() { return id; }
    public String getTitle() { return title; }
    public Set<User> getUsers() { return users; }

    public void setId(Long id) { this.id = id; }
    public void setTitle(String title) { this.title = title; }
    public void setUsers(Set<User> users) { this.users = users; }
}
