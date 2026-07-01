package com.smartwallet.data.local.entity;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.room.Entity;
import androidx.room.PrimaryKey;

import java.util.UUID;

/**
 * A group of people splitting expenses (roommates, trip mates).
 * Members are stored as a JSON-encoded list in {@link #membersJson}.
 */
@Entity(tableName = "split_groups")
public class SplitGroupEntity {

    @PrimaryKey
    @NonNull
    public String id = UUID.randomUUID().toString();

    @NonNull
    public String name = "";

    @Nullable
    public String description;

    @NonNull
    public String currency = "INR";

    /** JSON array of {name, email?, phone?} */
    @NonNull
    public String membersJson = "[]";

    @NonNull
    public String iconName = "ic_group";

    @NonNull
    public String colorHex = "#534AB7";

    public boolean archived;

    public long createdAt = System.currentTimeMillis();
}
