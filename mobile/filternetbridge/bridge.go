// Package filternetbridge exposes a small gomobile-safe API for Azadi Client.
package filternetbridge

import (
  "context"
  "fmt"
  "path/filepath"
  "time"
  "github.com/v7lthronyx1/filternet/pkg/filternet"
)

// RunDiagnostics runs real ISP probes and writes an offline HTML report.
// Run it while Azadi VPN is disconnected to measure the raw ISP route.
func RunDiagnostics(cacheDir, region, lang, operatorLabel string) (string, error) {
  if cacheDir == "" { return "", fmt.Errorf("cache directory is required") }
  if region == "" { region = "ir" }
  if lang == "" { lang = "fa" }
  ctx, cancel := context.WithTimeout(context.Background(), 90*time.Second)
  defer cancel()
  return filternet.RunToHTML(ctx, filternet.Options{
    OutputHTMLPath: filepath.Join(cacheDir, "filternet-report.html"),
    CacheDir: filepath.Join(cacheDir, "filternet-cache"),
    Region: region, Lang: lang, RedactIP: true, OperatorLabel: operatorLabel,
    Quick: false, SkipSpeedtest: false,
  })
}