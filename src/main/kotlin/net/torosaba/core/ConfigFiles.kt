package net.torosaba.core

import org.bukkit.configuration.file.YamlConfiguration
import java.io.File

/**
 * 設定ファイルの保存で、稼働中にディスク側で加えられた編集を失わないための読み書き。
 *
 * モジュールがメモリに保持する設定は有効化時点の内容であり、そのまま全体を保存すると、
 * 起動後にディスク側で編集された他のキーが無言で元に戻ってしまう。保存するときは
 * ディスク上の現在のファイルを読み直し、変更したいキーだけを差し替える。
 */
internal object ConfigFiles {
    /** [file] の現在の内容を読み、[write] の変更だけを反映して保存する。ファイルが無ければ空の設定から始める */
    fun update(file: File, write: (YamlConfiguration) -> Unit) {
        file.parentFile?.mkdirs()
        val disk = if (file.isFile) YamlConfiguration.loadConfiguration(file) else YamlConfiguration()
        write(disk)
        disk.save(file)
    }
}
