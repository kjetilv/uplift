package com.github.kjetilv.uplift.jmh;

import com.github.kjetilv.uplift.json.anno.CsvRecord;
import com.github.kjetilv.uplift.json.anno.Field;

@CsvRecord
public record FlatStringVotingRecord(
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
        @Field("undl_link") String link,
        @Field("ms_name") String name,
        @Field("ms_code") String code,
        @Field("ms_vote") String vote,
        String date,
        @Field("total_yes") String totalYes,
        @Field("total_no") String totalNo,
        @Field("total_abstentions") String totalAbstentions,
        @Field("total_non_voting") String totalNonVoting,
        @Field("total_ms") String totalCountries) {}
