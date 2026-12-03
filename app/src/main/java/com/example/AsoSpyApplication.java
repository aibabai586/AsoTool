package com.example;

import android.app.Application;

import com.example.data.repository.AsoRepository;

public class AsoSpyApplication extends Application {
    private AsoRepository repository;

    @Override
    public void onCreate() {
        super.onCreate();
        repository = new AsoRepository(this);
    }

    public AsoRepository getRepository() {
        return repository;
    }
}
