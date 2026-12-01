package com.xunwu.leida.entity;

import java.time.OffsetDateTime;

/**
 * 物品表 items(查询时联表带出分类、地点、发布者信息)
 */
public class Item {

    private Long id;
    private String title;
    private String description;
    private String type;
    private String status;
    private Long categoryId;
    private String categoryName;
    private Long locationId;
    private String locationName;
    /** 联表带出的楼栋名,匹配评分用 */
    private String building;
    private OffsetDateTime eventTime;
    private String imageUrl;
    private String zone;
    private String aiKeywords;
    private String aiStatus;
    private Integer bumpCount;
    private OffsetDateTime lastBumpedAt;
    private OffsetDateTime expireAt;
    private Integer publisherFoundCount;
    private Long publisherId;
    private String publisherName;
    private String publisherContact;
    private OffsetDateTime createdAt;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getType() {
        return type;
    }

    public void setType(String type) {
        this.type = type;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public Long getCategoryId() {
        return categoryId;
    }

    public void setCategoryId(Long categoryId) {
        this.categoryId = categoryId;
    }

    public String getCategoryName() {
        return categoryName;
    }

    public void setCategoryName(String categoryName) {
        this.categoryName = categoryName;
    }

    public Long getLocationId() {
        return locationId;
    }

    public void setLocationId(Long locationId) {
        this.locationId = locationId;
    }

    public String getLocationName() {
        return locationName;
    }

    public void setLocationName(String locationName) {
        this.locationName = locationName;
    }

    public String getBuilding() {
        return building;
    }

    public void setBuilding(String building) {
        this.building = building;
    }

    public OffsetDateTime getEventTime() {
        return eventTime;
    }

    public void setEventTime(OffsetDateTime eventTime) {
        this.eventTime = eventTime;
    }

    public String getImageUrl() {
        return imageUrl;
    }

    public void setImageUrl(String imageUrl) {
        this.imageUrl = imageUrl;
    }

    public String getZone() {
        return zone;
    }

    public void setZone(String zone) {
        this.zone = zone;
    }

    public String getAiKeywords() {
        return aiKeywords;
    }

    public void setAiKeywords(String aiKeywords) {
        this.aiKeywords = aiKeywords;
    }

    public String getAiStatus() {
        return aiStatus;
    }

    public void setAiStatus(String aiStatus) {
        this.aiStatus = aiStatus;
    }

    public Integer getBumpCount() {
        return bumpCount;
    }

    public void setBumpCount(Integer bumpCount) {
        this.bumpCount = bumpCount;
    }

    public OffsetDateTime getLastBumpedAt() {
        return lastBumpedAt;
    }

    public void setLastBumpedAt(OffsetDateTime lastBumpedAt) {
        this.lastBumpedAt = lastBumpedAt;
    }

    public OffsetDateTime getExpireAt() {
        return expireAt;
    }

    public void setExpireAt(OffsetDateTime expireAt) {
        this.expireAt = expireAt;
    }

    public Integer getPublisherFoundCount() {
        return publisherFoundCount;
    }

    public void setPublisherFoundCount(Integer publisherFoundCount) {
        this.publisherFoundCount = publisherFoundCount;
    }

    public Long getPublisherId() {
        return publisherId;
    }

    public void setPublisherId(Long publisherId) {
        this.publisherId = publisherId;
    }

    public String getPublisherName() {
        return publisherName;
    }

    public void setPublisherName(String publisherName) {
        this.publisherName = publisherName;
    }

    public String getPublisherContact() {
        return publisherContact;
    }

    public void setPublisherContact(String publisherContact) {
        this.publisherContact = publisherContact;
    }

    public OffsetDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(OffsetDateTime createdAt) {
        this.createdAt = createdAt;
    }
}
