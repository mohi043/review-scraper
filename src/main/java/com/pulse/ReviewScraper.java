package com.pulse;

import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.select.Elements;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;

import java.io.File;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

public class ReviewScraper {

    static class Review {
        public String title;
        public String review;
        public String date;
        public String source;

        Review(String title, String review, String date, String source) {
            this.title = title;
            this.review = review;
            this.date = date;
            this.source = source;
        }
    }

    private static final String USER_AGENT =
            "Mozilla/5.0 (Windows NT 10.0; Win64; x64)";

    public static void main(String[] args) throws Exception {

        if (args.length != 4) {
            System.out.println("Usage: <company> <startDate> <endDate> <source>");
            return;
        }

        String company = args[0].toLowerCase().replace(" ", "-");
        LocalDate startDate;
        LocalDate endDate;

        try {
            startDate = LocalDate.parse(args[1]);
            endDate = LocalDate.parse(args[2]);
        } catch (Exception e) {
            System.out.println("Invalid date format. Use yyyy-MM-dd");
            return;
        }

        if (startDate.isAfter(endDate)) {
            System.out.println("Start date should be before end date");
            return;
        }

        String source = args[3].toLowerCase();
        List<Review> reviews;

        if (source.equals("g2")) {
            reviews = fetchFromG2(company, startDate, endDate);
        } else if (source.equals("capterra")) {
            reviews = fetchFromCapterra(company, startDate, endDate);
        } else if (source.equals("trustradius")) {
            reviews = fetchFromTrustRadius(company, startDate, endDate);
        } else {
            System.out.println("Invalid source");
            return;
        }

        if (reviews.isEmpty()) {
            System.out.println("No reviews found for given inputs.");
        }

        ObjectMapper mapper = new ObjectMapper();
        mapper.enable(SerializationFeature.INDENT_OUTPUT);

        String fileName = company + "_" + source + "_reviews.json";
        mapper.writeValue(new File(fileName), reviews);

        System.out.println(reviews.size() + " reviews saved to " + fileName);
    }

    // ---------------- G2 ----------------
    private static List<Review> fetchFromG2(String company, LocalDate start, LocalDate end) {
        List<Review> reviews = new ArrayList<>();
        int page = 1;

        while (true) {
            try {
                String url = "https://www.g2.com/products/" + company + "/reviews?page=" + page;
                Document doc = Jsoup.connect(url)
                        .userAgent(USER_AGENT)
                        .timeout(10_000)
                        .get();

                Elements cards = doc.select("div.paper");
                if (cards.isEmpty()) break;

                for (Element card : cards) {
                    Element titleEl = card.selectFirst("h3");
                    Element bodyEl = card.selectFirst("p");
                    Element timeEl = card.selectFirst("time");

                    if (titleEl == null || bodyEl == null || timeEl == null) continue;

                    String title = titleEl.text();
                    String body = bodyEl.text();
                    String rawDate = timeEl.attr("datetime");

                    LocalDate date = LocalDate.parse(rawDate.substring(0, 10));
                    if (!date.isBefore(start) && !date.isAfter(end)) {
                        reviews.add(new Review(title, body, date.toString(), "G2"));
                    }
                }
                page++;
            } catch (Exception e) {
                break;
            }
        }
        return reviews;
    }

    // ---------------- Capterra ----------------
    private static List<Review> fetchFromCapterra(String company, LocalDate start, LocalDate end) {
        List<Review> reviews = new ArrayList<>();
        int page = 1;

        while (true) {
            try {
                String url = "https://www.capterra.com/p/" + company + "/reviews/?page=" + page;
                Document doc = Jsoup.connect(url)
                        .userAgent(USER_AGENT)
                        .timeout(10_000)
                        .get();

                Elements cards = doc.select("div.review");
                if (cards.isEmpty()) break;

                for (Element card : cards) {
                    Element titleEl = card.selectFirst("h3");
                    Element bodyEl = card.selectFirst("p");
                    Element timeEl = card.selectFirst("time");

                    if (titleEl == null || bodyEl == null || timeEl == null) continue;

                    String title = titleEl.text();
                    String body = bodyEl.text();
                    String rawDate = timeEl.text();

                    LocalDate date = LocalDate.parse(
                            rawDate, DateTimeFormatter.ofPattern("MMMM d, yyyy"));

                    if (!date.isBefore(start) && !date.isAfter(end)) {
                        reviews.add(new Review(title, body, date.toString(), "Capterra"));
                    }
                }
                page++;
            } catch (Exception e) {
                break;
            }
        }
        return reviews;
    }

    // ---------------- TrustRadius ----------------
    private static List<Review> fetchFromTrustRadius(String company, LocalDate start, LocalDate end) {
        List<Review> reviews = new ArrayList<>();
        int page = 1;

        while (true) {
            try {
                String url = "https://www.trustradius.com/products/" + company + "/reviews?page=" + page;
                Document doc = Jsoup.connect(url)
                        .userAgent(USER_AGENT)
                        .timeout(10_000)
                        .get();

                Elements cards = doc.select("div.review-content");
                if (cards.isEmpty()) break;

                for (Element card : cards) {
                    Element titleEl = card.selectFirst("h3");
                    Element bodyEl = card.selectFirst("p");
                    Element timeEl = card.selectFirst("time");

                    if (titleEl == null || bodyEl == null || timeEl == null) continue;

                    String title = titleEl.text();
                    String body = bodyEl.text();
                    String rawDate = timeEl.attr("datetime");

                    LocalDate date = LocalDate.parse(rawDate.substring(0, 10));
                    if (!date.isBefore(start) && !date.isAfter(end)) {
                        reviews.add(new Review(title, body, date.toString(), "TrustRadius"));
                    }
                }
                page++;
            } catch (Exception e) {
                break;
            }
        }
        return reviews;
    }
}
