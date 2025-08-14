package com.wsk.SEMS.Response;

import com.wsk.SEMS.Model.User;
import lombok.*;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
public class loginResponse {
    private String token;
    private User user;


}
