package com.github.kjetilv.uplift.jmh;

import com.github.kjetilv.uplift.json.anno.CsvRecord;
import com.github.kjetilv.uplift.json.anno.Field;
import java.net.URI;
import java.time.LocalDate;

@CsvRecord
public record VotingRecord(
        @Field("undl_id") String id,
        Country country,
        Item item,
        @Field("ms_vote") Vote vote,
        LocalDate date,
        Counts counts) {

    record Country(
            @Field("ms_name") String name, @Field("ms_code") String code) {

        @Override
        public String toString() {
            return name + "/" + code;
        }
    }

    record Item(
            String session,
            String resolution,
            String draft,
            @Field("committee_report") String report,
            String meeting,
            String title,
            @Field("agenda_title") String agendaTitle,
            String subjects,
            @Field("vote_note") String note,
            @Field("undl_link") URI link) {}

    record Counts(
            @Field("total_yes") Integer totalYes,
            @Field("total_no") Integer totalNo,
            @Field("total_abstentions") Integer totalAbstentions,
            @Field("total_non_voting") Integer totalNonVoting,
            @Field("total_ms") Integer totalCountries) {
        @Override
        public String toString() {
            return "["
                    + Vote.Y + totalYes + " "
                    + Vote.N + totalNo + " "
                    + Vote.A + totalAbstentions + " "
                    + Vote.X + totalNonVoting
                    + " /" + totalCountries + "]";
        }
    }

    @Override
    public String toString() {
        return getClass().getSimpleName() + "["
                + id + ": "
                + country + ": "
                + vote + "@" + date + " "
                + counts + ": "
                + item + ", "
                + "]";
    }

    enum Vote {
        Y,
        N,
        X,
        A
    }
}
