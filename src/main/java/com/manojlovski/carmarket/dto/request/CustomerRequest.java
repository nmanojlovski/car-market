package com.manojlovski.carmarket.dto.request;

import com.manojlovski.carmarket.model.enums.City;
import com.manojlovski.carmarket.model.enums.SellerType;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class CustomerRequest {

    @NotBlank
    @Size(max = 40)
    private String name;

    // Optional; only the city is asked for, never an exact address
    private City city;

    @Size(max = 20)
    private String phone;

    @NotNull
    private SellerType sellerType;

    // Optional spot on the map, shown to everyone on the seller's page. Both or neither.
    @DecimalMin("-90")
    @DecimalMax("90")
    private Double latitude;

    @DecimalMin("-180")
    @DecimalMax("180")
    private Double longitude;

    @AssertTrue(message = "latitude and longitude must be given together")
    private boolean isLocationComplete() {
        return (latitude == null) == (longitude == null);
    }

}
