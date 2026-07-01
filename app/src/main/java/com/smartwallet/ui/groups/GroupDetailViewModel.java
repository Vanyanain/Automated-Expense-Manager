package com.smartwallet.ui.groups;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.smartwallet.data.local.entity.SplitGroupEntity;
import com.smartwallet.data.repository.SplitRepository;
import com.smartwallet.ml.SettleUpCalculator;
import com.smartwallet.util.AppExecutors;
import com.smartwallet.util.MoneyUtil;

import java.util.List;

import javax.inject.Inject;

import dagger.hilt.android.lifecycle.HiltViewModel;

@HiltViewModel
public class GroupDetailViewModel extends ViewModel {

    private final SplitRepository repo;
    private final AppExecutors executors;

    private final MutableLiveData<String> groupName = new MutableLiveData<>();
    private final MutableLiveData<List<SettleUpCalculator.Transfer>> transfers = new MutableLiveData<>();
    private final MutableLiveData<String> shareText = new MutableLiveData<>();
    private String currency = "INR";

    @Inject
    public GroupDetailViewModel(SplitRepository repo, AppExecutors executors) {
        this.repo = repo;
        this.executors = executors;
    }

    public LiveData<String> getGroupName() { return groupName; }
    public LiveData<List<SettleUpCalculator.Transfer>> getTransfers() { return transfers; }
    public LiveData<String> getShareText() { return shareText; }
    public String getCurrency() { return currency; }

    public void load(String groupId) {
        executors.disk().execute(() -> {
            SplitGroupEntity g = repo.getGroupSync(groupId);
            if (g != null) {
                groupName.postValue(g.name);
                currency = g.currency;
            }
            transfers.postValue(repo.computeSettlement(groupId));
        });
    }

    public void prepareShare(String groupId) {
        executors.disk().execute(() ->
                shareText.postValue(repo.buildShareSummary(groupId, MoneyUtil.symbol(currency))));
    }
}
