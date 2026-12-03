package com.example.ui;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.example.AsoSpyApplication;
import com.example.data.local.AlertHistoryEntity;
import com.example.data.local.MonitoredKeywordEntity;
import com.example.data.local.WatchlistEntity;
import com.example.data.local.WatchlistEntryEntity;
import com.example.data.repository.AsoRepository;
import com.example.data.repository.SeedCatalog;
import com.example.model.AppItem;

import java.util.List;

public class AsoViewModel extends AndroidViewModel {
    private final AsoRepository repository;

    private final MutableLiveData<AppItem> compareAppA = new MutableLiveData<>();
    private final MutableLiveData<AppItem> compareAppB = new MutableLiveData<>();
    private final MutableLiveData<AppItem> auditTargetApp = new MutableLiveData<>();
    private final MutableLiveData<Integer> pendingToolsTab = new MutableLiveData<>(null);
    private final MutableLiveData<Integer> pendingExploreTab = new MutableLiveData<>(null);
    private final MutableLiveData<String> pendingSearchQuery = new MutableLiveData<>(null);
    private final MutableLiveData<String> pendingLocalizeId = new MutableLiveData<>(null);
    private final MutableLiveData<String> pendingAdsTxtQuery = new MutableLiveData<>(null);

    public AsoViewModel(@NonNull Application application) {
        super(application);
        repository = ((AsoSpyApplication) application).getRepository();
        List<AppItem> featured = SeedCatalog.getFeaturedApps();
        if (featured.size() >= 2) {
            compareAppA.setValue(featured.get(0));
            compareAppB.setValue(featured.get(1));
            auditTargetApp.setValue(featured.get(0));
        }
    }

    public AsoRepository getRepository() {
        return repository;
    }

    public LiveData<List<WatchlistEntity>> observeWatchlists() {
        return repository.observeWatchlists();
    }

    public LiveData<List<WatchlistEntryEntity>> observeAllEntries() {
        return repository.observeAllEntries();
    }

    public LiveData<List<MonitoredKeywordEntity>> observeMonitoredKeywords() {
        return repository.observeMonitoredKeywords();
    }

    public LiveData<List<AlertHistoryEntity>> observeAlertHistory() {
        return repository.observeAlertHistory();
    }

    public LiveData<AppItem> getCompareAppA() { return compareAppA; }
    public LiveData<AppItem> getCompareAppB() { return compareAppB; }
    public LiveData<AppItem> getAuditTargetApp() { return auditTargetApp; }

    public void setCompareAppA(AppItem item) { compareAppA.setValue(item); }
    public void setCompareAppB(AppItem item) { compareAppB.setValue(item); }
    public void setAuditTargetApp(AppItem item) { auditTargetApp.setValue(item); }

    public LiveData<Integer> getPendingToolsTab() { return pendingToolsTab; }
    public void requestToolsTab(int tabIndex) { pendingToolsTab.setValue(tabIndex); }
    public void clearPendingToolsTab() { pendingToolsTab.setValue(null); }

    public LiveData<Integer> getPendingExploreTab() { return pendingExploreTab; }
    public void requestExploreTab(int tabIndex) { pendingExploreTab.setValue(tabIndex); }
    public void clearPendingExploreTab() { pendingExploreTab.setValue(null); }

    public LiveData<String> getPendingSearchQuery() { return pendingSearchQuery; }
    public void requestSearchQuery(String query) { pendingSearchQuery.setValue(query); }
    public void clearPendingSearchQuery() { pendingSearchQuery.setValue(null); }

    public LiveData<String> getPendingLocalizeId() { return pendingLocalizeId; }
    public void requestLocalizeId(String appId) { pendingLocalizeId.setValue(appId); }
    public void clearPendingLocalizeId() { pendingLocalizeId.setValue(null); }

    public LiveData<String> getPendingAdsTxtQuery() { return pendingAdsTxtQuery; }
    public void requestAdsTxtQuery(String domainOrId) { pendingAdsTxtQuery.setValue(domainOrId); }
    public void clearPendingAdsTxtQuery() { pendingAdsTxtQuery.setValue(null); }
}
