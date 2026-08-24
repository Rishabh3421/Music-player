import json, urllib.request

url = "https://api.audius.co/v1/tracks/search?query=electronic&app_name=TESTAPP"
req = urllib.request.Request(url)
response = urllib.request.urlopen(req)
data = json.loads(response.read())

track = data['data'][0]
print("Track ID:", track.get('id'))
print("Title:", track.get('title'))
print("User name:", track['user'].get('name'))
print("Artwork:", track['artwork'].get('480x480'))
