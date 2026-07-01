package com.smartwallet.ui.groups;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.ViewModel;

import com.smartwallet.data.local.entity.SplitGroupEntity;
import com.smartwallet.data.repository.SplitRepository;
import com.smartwallet.util.AppExecutors;

import java.util.List;

import javax.inject.Inject;

import dagger.hilt.android.lifecycle.HiltViewModel;

@HiltViewModel
public class GroupsViewModel extends ViewModel {

    private final SplitRepository repo;
    private final AppExecutors executors;

    @Inject
    public GroupsViewModel(SplitRepository repo, AppExecutors executors) {
        this.repo = repo;
        this.executors = executors;
    }

    public LiveData<List<SplitGroupEntity>> getGroups() {
        return repo.getActiveGroups();
    }

    public void createGroup(String name, String membersCsv, String currency) {
        executors.disk().execute(() -> {
            SplitGroupEntity g = new SplitGroupEntity();
            g.name = name;
            g.currency = currency;
            // membersJson is a simple JSON array of names.
            String[] parts = membersCsv.split(",");
            StringBuilder json = new StringBuilder("[");
            for (int i = 0; i < parts.length; i++) {
                String m = parts[i].trim();
                if (m.isEmpty()) continue;
                if (json.length() > 1) json.append(",");
                json.append("\"").append(m.replace("\"", "")).append("\"");
            }
            json.append("]");
            g.membersJson = json.toString();
            repo.createGroup(g);
        });
    }
}
