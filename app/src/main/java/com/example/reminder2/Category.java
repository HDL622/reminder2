package com.example.reminder2;

public class Category {
    private String id;
    private String name;
    private int color;
    private String icon;
    private int sortOrder;

    public Category(String id, String name, int color, String icon, int sortOrder) {
        this.id = id;
        this.name = name;
        this.color = color;
        this.icon = icon;
        this.sortOrder = sortOrder;
    }

    public String getId() { return id; }
    public String getName() { return name; }
    public int getColor() { return color; }
    public String getIcon() { return icon; }
    public int getSortOrder() { return sortOrder; }

    public void setName(String n) { this.name = n; }
    public void setColor(int c) { this.color = c; }
    public void setIcon(String i) { this.icon = i; }
    public void setSortOrder(int o) { this.sortOrder = o; }
}