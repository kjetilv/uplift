package com.github.kjetilv.uplift.jmh;

import com.github.kjetilv.uplift.json.anno.CsvRecord;
import com.github.kjetilv.uplift.json.anno.Field;
import java.net.URI;
import java.time.LocalDate;

@CsvRecord
public record FlatVotingRecord(
        @Field("undl_id") String id,
        String session,
        String resolution,
        String draft,
        @Field("committee_report") String report,
        String meeting,
        String title,
        @Field("agenda_title") String agendaTitle,
        String subjects,
        @Field("vote_note") String note,
        @Field("undl_link") URI link,
        @Field("ms_name") String name,
        @Field("ms_code") String code,
        @Field("ms_vote") Vote vote,
        LocalDate date,
        @Field("total_yes") Integer totalYes,
        @Field("total_no") Integer totalNo,
        @Field("total_abstentions") Integer totalAbstentions,
        @Field("total_non_voting") Integer totalNonVoting,
        @Field("total_ms") Integer totalCountries) {

    enum Vote {
        Y,
        N,
        X,
        A
    }
}
