package com.manojlovski.carmarket.service;

import com.manojlovski.carmarket.dto.request.AccountRequest;
import com.manojlovski.carmarket.dto.response.AccountResponse;

public interface AccountService {

    AccountResponse getCurrentAccount();

    AccountResponse findById(String id);

    AccountResponse createAccount(AccountRequest accountRequest);

    AccountResponse updateAccount(String id, AccountRequest accountRequest);

    void deleteAccount(String id);
}
