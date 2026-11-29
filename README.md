# Simple Japanese Keyboard (Android IME)

Android で動作するカスタムキーボードアプリ（`InputMethodService`）のプロジェクト一式です。

## スマホだけで APK を作る方法（GitHub Actions を使う手順）
パソコンがなくても、GitHub の無料クラウドビルド機能を使ってスマホのブラウザから APK を生成・ダウンロードできます。

1. スマホのブラウザで GitHub にログインし、新しいリポジトリを作成します。
2. この ZIP を展開した中身（`.github` フォルダを含むすべてのファイル）をリポジトリにアップロードします。
3. リポジトリ上部の **Actions** タブを開き、**Build Debug APK** を実行します（プッシュ時は自動実行されます）。
4. 完了後、ビルド結果のページ下部にある **Artifacts > SimpleJapaneseKeyboard-debug-apk** をタップしてダウンロードし、中の `app-debug.apk` をスマホで開いてインストールします。
