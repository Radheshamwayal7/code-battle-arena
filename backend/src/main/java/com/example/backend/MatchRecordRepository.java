package com.example.backend;

import java.util.List;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface MatchRecordRepository extends JpaRepository<MatchRecord, Long> {

    interface Score {
        String getName();
        long getWins();
    }

    @Query("select m.winner as name, count(m) as wins from MatchRecord m "
            + "where m.winner <> 'DRAW' group by m.winner order by count(m) desc")
    List<Score> top(Pageable page);
}
