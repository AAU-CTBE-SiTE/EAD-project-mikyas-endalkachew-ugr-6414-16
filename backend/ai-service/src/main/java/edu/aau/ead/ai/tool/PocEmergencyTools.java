package edu.aau.ead.ai.tool;

import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.stereotype.Component;

import java.util.Map;

@Slf4j
@Component
public class PocEmergencyTools {

    @Tool(description = "Returns the current readiness status and available unit count for a given emergency team type (MEDICAL, FIRE, POLICE, RESCUE)")
    public Map<String, Object> checkTeamReadiness(
            @ToolParam(description = "Team type: MEDICAL, FIRE, POLICE, or RESCUE") String teamType
    ) {
        log.info(">>> POC TOOL INVOKED by LLM: checkTeamReadiness(teamType={})", teamType);
        return Map.of(
                "teamType", teamType.toUpperCase(),
                "availableUnits", 4,
                "status", "READY",
                "note", "Simulated POC data — Day 9 will call emergency-core-service"
        );
    }
}