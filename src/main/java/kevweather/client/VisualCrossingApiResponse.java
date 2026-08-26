package kevweather.client;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.util.List;

@JsonIgnoreProperties(ignoreUnknown = true)
public class VisualCrossingApiResponse {

    private String resolvedAddress;
    private List<VisualCrossingDay> days;

    public String getResolvedAddress() {
        return resolvedAddress;
    }

    public void setResolvedAddress(String resolvedAddress) {
        this.resolvedAddress = resolvedAddress;
    }

    public List<VisualCrossingDay> getDays() {
        return days;
    }

    public void setDays(List<VisualCrossingDay> days) {
        this.days = days;
    }
}