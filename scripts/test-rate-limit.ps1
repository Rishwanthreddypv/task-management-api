param(
    [string]$BaseUrl = 'http://localhost:8080',
    [Parameter(Mandatory = $true)][string]$AccessToken,
    [ValidateRange(10,100)][int]$Count = 30
)

Add-Type -AssemblyName System.Net.Http
$client = [System.Net.Http.HttpClient]::new()
$client.DefaultRequestHeaders.Authorization =
    [System.Net.Http.Headers.AuthenticationHeaderValue]::new('Bearer', $AccessToken)
$requests = @()
try {
    # Start with a replenished rate-limit allowance, then send requests concurrently.
    Start-Sleep -Seconds 2
    for ($i = 0; $i -lt $Count; $i++) {
        $requests += $client.GetAsync("$BaseUrl/api/tasks")
    }
    [System.Threading.Tasks.Task]::WaitAll([System.Threading.Tasks.Task[]]$requests)
    $statuses = @()
    foreach ($request in $requests) {
        $response = $request.Result
        $status = [int]$response.StatusCode
        $statuses += $status
        if ($status -eq 429) {
            if ($response.Content.Headers.ContentType.MediaType -ne 'application/json') {
                throw 'Expected application/json for 429'
            }
            $body = $response.Content.ReadAsStringAsync().Result | ConvertFrom-Json
            if ($body.error -ne 'Too many requests') {
                throw 'Unexpected rate-limit response body'
            }
        } elseif ($status -ne 200) {
            throw "Unexpected status $status"
        }
        $response.Dispose()
    }
    $statuses | Group-Object | Select-Object Name, Count
    if ($statuses -notcontains 429 -or $statuses -notcontains 200) {
        throw 'Expected both forwarded requests and rate-limited requests.'
    }
    Write-Host 'Gateway forwarding and JSON rate limiting verified.'
} finally {
    $client.Dispose()
}
