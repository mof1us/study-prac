package ru.mofius.prac.server.mvc;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import ru.mofius.prac.domain.climate.ClimateService;
import ru.mofius.prac.domain.climate.MetricRange;
import ru.mofius.prac.domain.monitoring.FarmService;

import tools.jackson.databind.ObjectMapper;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;

@Controller
public class FarmController {
    private final FarmService farm;
    private final ClimateService climate;
    private final ObjectMapper json;

    public FarmController(FarmService farm, ClimateService climate, ObjectMapper json) {
        this.farm = farm;
        this.climate = climate;
        this.json = json;
    }

    @ModelAttribute("today")
    public LocalDate today() {
        return FarmService.today();
    }

    @GetMapping("/")
    public String flock(@RequestParam(defaultValue = "") String q, Model model) {
        model.addAttribute("birds", farm.flock(q));
        model.addAttribute("q", q);
        return "flock";
    }

    @GetMapping("/birds/new")
    public String registration(Model model) {
        model.addAttribute("types", farm.types());
        model.addAttribute("sensors", farm.sensors());
        return "register";
    }

    @PostMapping("/birds")
    public String register(
            @RequestParam String name,
            @RequestParam LocalDate hatch,
            @RequestParam long type,
            @RequestParam long sensor,
            Model model) {
        try {
            return "redirect:/birds/" + farm.register(name, hatch, type, sensor);
        } catch (IllegalArgumentException ex) {
            model.addAttribute("error", ex.getMessage());
            model.addAttribute("name", name);
            model.addAttribute("hatch", hatch);
            model.addAttribute("type", type);
            model.addAttribute("sensor", sensor);
            return registration(model);
        }
    }

    @GetMapping("/birds/{id}")
    public String detail(@PathVariable long id, Model model) {
        var bird = farm.bird(id);
        if (bird.get("hatched_on") == null || bird.get("sensor_id") == null) {
            model.addAttribute("types", farm.types());
            model.addAttribute("sensors", farm.sensors());
        }
        var weights = farm.weights(id);
        addClimate(bird, model);
        model.addAttribute("weights", weights.reversed());
        if (weights.size() > 1) model.addAttribute("points", plot(weights));
        return "detail";
    }

    @GetMapping("/birds/{id}/climate")
    public String birdClimate(@PathVariable long id, Model model) {
        var bird = farm.bird(id);
        addClimate(bird, model);
        return "detail :: readings";
    }

    private void addClimate(Map<String, Object> bird, Model model) {
        model.addAttribute("bird", bird);
        var assessment = climate.assess((Long) bird.get("stage_id"), (Long) bird.get("sensor_id"));
        model.addAttribute("climate", assessment);
        model.addAttribute("history", json.writeValueAsString(assessment.history()));
    }

    @PostMapping("/birds/{id}/registration")
    public String complete(
            @PathVariable long id,
            @RequestParam LocalDate hatch,
            @RequestParam long type,
            @RequestParam long sensor,
            RedirectAttributes flash) {
        try {
            farm.completeRegistration(id, hatch, type, sensor);
            flash.addFlashAttribute("notice", "Карточка дополнена.");
        } catch (IllegalArgumentException ex) {
            flash.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/birds/" + id;
    }

    private String plot(List<FarmService.Weight> weights) {
        LocalDate first = weights.getFirst().day();
        long days = ChronoUnit.DAYS.between(first, weights.getLast().day());
        double max = weights.stream().mapToInt(FarmService.Weight::grams).max().orElseThrow();
        return weights.stream()
                .map(
                        w ->
                                String.format(
                                        Locale.ROOT,
                                        "%.2f,%.2f",
                                        8 + 584.0 * ChronoUnit.DAYS.between(first, w.day()) / days,
                                        92 - 80 * w.grams() / max))
                .collect(Collectors.joining(" "));
    }

    @PostMapping("/birds/{id}/weights")
    public String weigh(
            @PathVariable long id,
            @RequestParam LocalDate date,
            @RequestParam int grams,
            RedirectAttributes flash) {
        try {
            farm.weigh(id, date, grams);
            flash.addFlashAttribute("notice", "Взвешивание сохранено.");
        } catch (IllegalArgumentException ex) {
            flash.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/birds/" + id;
    }

    @GetMapping("/climate")
    public String climate(@RequestParam(required = false) Long sensor, Model model) {
        var sensors = farm.sensors();
        if (sensor == null && !sensors.isEmpty()) sensor = (Long) sensors.getFirst().get("id");
        var samples = climate.samples(sensor, 30);
        model.addAttribute("sensors", sensors);
        model.addAttribute("sensor", sensor);
        model.addAttribute("samples", samples);
        model.addAttribute("fresh", !samples.isEmpty() && climate.fresh(samples.getFirst()));
        return "climate";
    }

    @GetMapping("/profiles")
    public String profiles(Model model) {
        model.addAttribute("stages", climate.stages());
        return "profiles";
    }

    @PostMapping("/profiles/{id}")
    public String update(
            @PathVariable long id,
            @RequestParam ClimateService.Metric metric,
            @RequestParam double lower,
            @RequestParam double target,
            @RequestParam double upper,
            RedirectAttributes flash) {
        try {
            climate.update(id, metric, new MetricRange(lower, target, upper));
            flash.addFlashAttribute("notice", "Диапазон сохранён.");
        } catch (IllegalArgumentException ex) {
            flash.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/profiles";
    }
}
