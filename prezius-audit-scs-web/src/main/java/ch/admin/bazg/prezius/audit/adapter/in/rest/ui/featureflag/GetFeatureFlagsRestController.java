package ch.admin.bazg.prezius.audit.adapter.in.rest.ui.featureflag;

import ch.admin.bazg.prezius.audit.config.FeatureFlags;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.togglz.core.Feature;

import java.util.Arrays;
import java.util.Map;

import static java.util.stream.Collectors.toMap;

@RestController
@RequestMapping("/ui-api/")
@Tag(name = "Endpoints for features", description = "Prezius Feature Resource")
class GetFeatureFlagsRestController {

    @Operation(summary = "Returns the feature states.",
               responses = {@ApiResponse(responseCode = "200", description = "Success")})
    @GetMapping("features")
    Map<String, Boolean> getFeatures() {
        return Arrays.stream(FeatureFlags.values()).collect(toMap(FeatureFlags::name, Feature::isActive));
    }
}
