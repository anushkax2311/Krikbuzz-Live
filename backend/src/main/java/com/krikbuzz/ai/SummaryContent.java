package com.krikbuzz.ai;

import java.util.List;

record SummaryContent(List<String> highlights, List<String> batting, List<String> bowling,
        List<String> turningPoints) {
}
