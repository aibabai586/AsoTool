package com.example.model;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class AppAdsTxtReport {
    public String domain;
    public String urlChecked;
    public boolean found;
    public int totalLines;
    public int directCount;
    public int resellerCount;
    public final Map<String, Integer> networkCounts = new LinkedHashMap<>();
    public final List<String> sampleLines = new ArrayList<>();
    public String statusMessage;
}
