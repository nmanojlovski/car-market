package com.manojlovski.carmarket.images;

import com.manojlovski.carmarket.model.Car;
import com.manojlovski.carmarket.model.Customer;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

// Runs the ImageCheck on new car photos and logos, before they are stored. A refused one turns the upload away
// (400, nothing saved) and the admins get a PHOTO_REFUSED report, so they see who tries; a doubtful or unchecked
// one goes on the site and the admins get a PHOTO_CHECK report about it. See the README's "Photo check".
@Slf4j
@Component
@RequiredArgsConstructor
public class PhotoChecks {

    public static final String PHOTO_REFUSED = "New photo %d isn't allowed: it may show sexual or violent content";
    public static final String LOGO_REFUSED = "This logo isn't allowed: it may show sexual or violent content";

    private final ImageCheck imageCheck;
    private final PhotoCheckReports reports;

    // A picture to check: the thumbnail when there is one, which is plenty for the check and quicker to send
    public record Picture(byte[] looked, String contentType) {
    }

    // All of a car's new photos at once, as each takes about a second. Throws for a refused one; otherwise answers
    // what the admins should look at, one line per photo ("photo 2: violence 0.55"), empty when all are fine.
    public List<String> checkPhotos(Car car, List<Picture> pictures) {
        List<ImageCheck.Result> results = checkAll(pictures);
        List<String> refused = new ArrayList<>();
        int firstRefused = 0;
        List<String> findings = new ArrayList<>();
        for (int i = 0; i < results.size(); i++) {
            ImageCheck.Result result = results.get(i);
            if (result.verdict() == ImageCheck.Verdict.REFUSED) {
                firstRefused = firstRefused == 0 ? i + 1 : firstRefused;
                refused.add("photo " + (i + 1) + ": " + result.what());
            } else if (result.verdict() != ImageCheck.Verdict.FINE) {
                findings.add("photo " + (i + 1) + ": " + result.what());
            }
        }
        if (!refused.isEmpty()) {
            reports.refused(car.getCustomer().getId(), car.getId(), "Photo check refused new photos for the "
                    + car.getYear() + " " + car.getBrand() + " " + car.getModel() + ": " + String.join("; ", refused)
                    + ". Nothing of that upload was saved.");
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, PHOTO_REFUSED.formatted(firstRefused));
        }
        return findings;
    }

    // The report about a car's new photos, when checkPhotos found anything
    public void reportCar(Car car, List<String> findings) {
        if (!findings.isEmpty()) {
            reports.doubtful(car.getCustomer().getId(), car, "Photo check, new photos: " + String.join("; ", findings));
        }
    }

    public void checkLogo(Customer customer, Picture logo) {
        ImageCheck.Result result = checkAll(List.of(logo)).getFirst();
        if (result.verdict() == ImageCheck.Verdict.REFUSED) {
            reports.refused(customer.getId(), null,
                    "Photo check refused a new logo: " + result.what() + ". It wasn't saved.");
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, LOGO_REFUSED);
        }
        if (result.verdict() != ImageCheck.Verdict.FINE) {
            reports.doubtful(customer.getId(), null, "Photo check, new logo: " + result.what());
        }
    }

    private List<ImageCheck.Result> checkAll(List<Picture> pictures) {
        if (pictures.size() == 1) {
            Picture picture = pictures.getFirst();
            return List.of(imageCheck.check(picture.looked(), picture.contentType()));
        }
        try (ExecutorService threads = Executors.newVirtualThreadPerTaskExecutor()) {
            List<Future<ImageCheck.Result>> running = pictures.stream()
                    .map(picture -> threads.submit(() -> imageCheck.check(picture.looked(), picture.contentType())))
                    .toList();
            List<ImageCheck.Result> results = new ArrayList<>();
            for (Future<ImageCheck.Result> result : running) {
                results.add(result.get());
            }
            return results;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Interrupted while checking photos", e);
        } catch (ExecutionException e) {
            throw new IllegalStateException("The photo check failed", e.getCause());
        }
    }
}
