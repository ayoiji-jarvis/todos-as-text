package com.todosastext.app;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Both summaries use the same active task lines and retain their original text. */
public final class TopItems {
    private static final Pattern GROUP = Pattern.compile("\\[([^\\[\\]]*)\\]\\s*");
    private TopItems() {}

    public static final class Summary {
        public final String top, critical;
        public final int pendingCount;
        Summary(String top, String critical, int pendingCount) {
            this.top=top; this.critical=critical; this.pendingCount=pendingCount;
        }
    }

    public static String from(String note) { return summarize(note,2).top; }

    public static Summary summarize(String note, int limit) {
        StringBuilder top=new StringBuilder(), critical=new StringBuilder();
        int remaining=Math.max(1,Math.min(5,limit));
        int pendingCount=0;
        for(String line:Cleanup.clean(note).split("\n")) {
            String task=line.trim();
            if(!task.startsWith("-") || !TaskLine.hasMarkerBoundary(task,1)) continue;
            pendingCount++;
            if(remaining>0) {
                appendLine(top,line);
                remaining--;
            }
            Matcher groups=GROUP.matcher(task.substring(1).trim());
            int start=0;
            boolean flagged=false;
            while(groups.region(start,groups.regionEnd()).lookingAt()) {
                for(String token:groups.group(1).split("[,{}]")) {
                    String directive=token.trim();
                    if(directive.equalsIgnoreCase("critical") || directive.equalsIgnoreCase("p0") || directive.equalsIgnoreCase("p1")) flagged=true;
                }
                start=groups.end();
            }
            if(flagged) appendLine(critical,line);
        }
        return new Summary(top.toString(),critical.toString(),pendingCount);
    }

    private static void appendLine(StringBuilder dest,String line) {
        if(dest.length()>0) dest.append('\n');
        dest.append(line);
    }
}
