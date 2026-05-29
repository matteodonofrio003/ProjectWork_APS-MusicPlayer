package com.musicmanager.model.entities;

public interface Track {
    String getTitle();
    String getAuthor();
    int getDuration();
    String getGenre();
    int getYear();
    void play();
}
