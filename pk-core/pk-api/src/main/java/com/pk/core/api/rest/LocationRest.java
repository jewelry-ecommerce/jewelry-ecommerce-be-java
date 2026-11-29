package com.pk.core.api.rest;

import com.pk.core.business.service.GhnShippingService;
import com.pk.core.business.web.AbstractRest;
import com.pk.core.common.web.BaseRes;
import com.pk.core.model.constant.UrlConstant;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Master-data địa chỉ 2 cấp (tỉnh → phường) từ GHN v3. */
@RestController
@RequestMapping(UrlConstant.Common.API + UrlConstant.Common.VERSION)
@RequiredArgsConstructor
public class LocationRest extends AbstractRest {

    private final GhnShippingService shipping;

    @GetMapping(UrlConstant.Location.PROVINCES)
    public BaseRes provinces(@RequestParam(required = false) String search,
                             HttpServletRequest rq, HttpServletResponse rs) {
        try {
            return restSuccessHandle.handleSuccess(shipping.listProvinces(search));
        } catch (Exception ex) {
            return restErrorHandle.handleException(ex, rq, rs);
        }
    }

    @GetMapping(UrlConstant.Location.PROVINCES + "/{provinceCode}/wards")
    public BaseRes wards(@PathVariable long provinceCode,
                         @RequestParam(required = false) String search,
                         HttpServletRequest rq, HttpServletResponse rs) {
        try {
            return restSuccessHandle.handleSuccess(shipping.listWards(provinceCode, search));
        } catch (Exception ex) {
            return restErrorHandle.handleException(ex, rq, rs);
        }
    }
}
