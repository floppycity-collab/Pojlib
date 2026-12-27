package pojlib.account;

import android.app.Activity;

import com.google.gson.Gson;

import org.json.JSONException;

import java.io.File;
import java.io.FileReader;
import java.io.IOException;
import java.util.UUID;

import javax.annotation.Nullable;

import pojlib.util.Constants;
import pojlib.util.GsonUtils;
import pojlib.util.Logger;
import pojlib.util.MSAException;

public class MinecraftAccount {
    public String accessToken;
    public String uuid;
    public String username;
    public long expiresIn;
    public String userType = "msa";
    public boolean offline = false;

    public static MinecraftAccount login(Activity activity, String gameDir, String[] response) throws MSAException, IOException, JSONException {
        String mcToken = Msa.acquireXBLToken(response[0]);
        Msa instance = new Msa(activity);
        MinecraftAccount account = instance.performLogin(mcToken);
        account.expiresIn = Long.parseLong(response[1]);

        GsonUtils.objectToJsonFile(gameDir + "/account.json", account);
        return account;
    }

    /**
     * Creates an offline (local) account for single-player play without Microsoft authentication.
     * No multiplayer servers or skins will be available.
     */
    public static MinecraftAccount createOffline(Activity activity, String gameDir, String username) {
        MinecraftAccount acc = new MinecraftAccount();
        acc.accessToken = "";
        acc.username = username != null && !username.isEmpty() ? username : "Player";
        // Generate a name-based offline UUID (Minecraft's offline UUID scheme)
        acc.uuid = UUID.nameUUIDFromBytes(("OfflinePlayer:" + acc.username).getBytes()).toString();
        acc.expiresIn = 0;
        acc.offline = true;
        acc.userType = "legacy";

        try {
            GsonUtils.objectToJsonFile(gameDir + "/account.json", acc);
        } catch (IOException e) {
            Logger.getInstance().appendToLog("Failed to save offline account: " + e);
        }

        return acc;
    }

    public static boolean logout(Activity activity) {
        File accountFile = new File(activity.getFilesDir() + "/accounts/account.json");
        File accountCache = new File(Constants.USER_HOME + "/cache_data");

        return accountFile.delete() && accountCache.delete();
    }

    //Try this before using login - the account will have been saved to disk if previously logged in
    public static MinecraftAccount load(String path, @Nullable String newToken, @Nullable String expire) {
        MinecraftAccount acc;
        try {
            acc = new Gson().fromJson(new FileReader(path + "/account.json"), MinecraftAccount.class);
            if (acc == null) return null;
            if(newToken != null && !acc.offline) {
                acc.accessToken = Msa.acquireXBLToken(newToken);
            }
            if(expire != null) {
                acc.expiresIn = Long.parseLong(expire);
            }
            GsonUtils.objectToJsonFile(path + "/account.json", acc);
            return acc;
        } catch (IOException | JSONException | MSAException e) {
            Logger.getInstance().appendToLog("Unable to load account! | " + e);
            return null;
        }
    }

    public static String getSkinFaceUrl(MinecraftAccount account) {
        if (account.offline) {
            return null; // no skin server for offline accounts
        }
        try {
            return Constants.MINOTAR_URL + "/helm/" + account.uuid;
        } catch (NullPointerException e) {
            Logger.getInstance().appendToLog("Username likely not set! Please set your username at Minecraft.net and try again. | " + e);
            return null;
        }
    }
}
