package com.musicmanager.model.entities;

import java.util.List;

public interface TrackCollection {
    void addTrack(String title, String author, int duration, String genre, int year);
    boolean removeTrack(Track track);
    List<Track> getTracks();
}
