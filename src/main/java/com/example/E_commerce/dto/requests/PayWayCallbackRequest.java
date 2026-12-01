package com.example.E_commerce.dto.requests;

import com.fasterxml.jackson.annotation.JsonAlias;

import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
public class PayWayCallbackRequest {

    @JsonAlias({"tran_id", "tranId"})
    private String tranId;

    private String apv;

    private String status;

    @JsonAlias({"return_params", "returnParams"})
    private String returnParams;
}
