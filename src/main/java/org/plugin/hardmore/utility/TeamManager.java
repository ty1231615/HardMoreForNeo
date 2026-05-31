package org.plugin.hardmore.utility;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.scores.PlayerTeam;
import net.minecraft.world.scores.Scoreboard;

import java.util.UUID;

/**
 * プレイヤーごとの専用チームを管理するユーティリティ
 */
public class TeamManager {
    private static final String TEAM_PREFIX = "hm_team_";

    /**
     * プレイヤー専用のチームを取得または作成し、プレイヤーを所属させます。
     */
    public static PlayerTeam getOrCreatePlayerTeam(Player player) {
        Scoreboard scoreboard = player.getScoreboard();
        String teamName = TEAM_PREFIX + player.getUUID().toString().substring(0, 16).replace("-", "");
        
        PlayerTeam team = scoreboard.getPlayerTeam(teamName);
        if (team == null) {
            team = scoreboard.addPlayerTeam(teamName);
            team.setDisplayName(net.minecraft.network.chat.Component.literal(player.getName().getString() + "'s Team"));
            team.setAllowFriendlyFire(false); // チーム内攻撃無効
            team.setSeeFriendlyInvisibles(true);
        }
        
        // プレイヤー自身をチームに追加
        if (player.getTeam() == null || !player.getTeam().getName().equals(teamName)) {
            scoreboard.addPlayerToTeam(player.getScoreboardName(), team);
        }
        
        return team;
    }

    /**
     * エンティティを特定のプレイヤーのチームに参加させます。
     */
    public static void joinPlayerTeam(Entity mob, Player owner) {
        PlayerTeam team = getOrCreatePlayerTeam(owner);
        mob.level().getScoreboard().addPlayerToTeam(mob.getScoreboardName(), team);
    }

    public static void leavePlayerTeam(Entity mob, Player player) {
        PlayerTeam team = getOrCreatePlayerTeam(player);
        mob.level().getScoreboard().removePlayerTeam(team);
    }
}
