package com.pizzadronz.api.model;

public class Position {
    private Double lng;
    private Double lat;

    public Double getLng() {
        return lng;
    }

    public void setLng(Double lng) {
        this.lng = lng;
    }

    public Double getLat(){
        return lat;
    }

    public void setLat(Double lat){
        this.lat = lat;
    }

    public Position(Double lng, Double lat){
        this.lng = lng;
        this.lat = lat;
    }

    //default constructor for SpringBoot in case it needs to deserialise
    public Position(){}
}
