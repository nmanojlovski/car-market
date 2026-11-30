package com.manojlovski.carmarket.dto.request;

import com.manojlovski.carmarket.model.enums.SellerType;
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

    @Size(max = 60)
    private String address;

    @Size(max = 20)
    private String phone;

    @NotNull
    private SellerType sellerType;

}
