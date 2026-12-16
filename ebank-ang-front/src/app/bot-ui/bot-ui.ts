import {Component, inject} from '@angular/core';
import {FormsModule} from '@angular/forms';
import {HttpClient, HttpDownloadProgressEvent, HttpEvent, HttpEventType} from '@angular/common/http';
import {MarkdownModule} from 'ngx-markdown';
import {AsyncPipe, JsonPipe} from '@angular/common';
import {LoadingService} from '../services/loading.service';
import {map, Observable} from 'rxjs';

@Component({
  selector: 'app-bot-ui',
  imports: [
    FormsModule, MarkdownModule, AsyncPipe, JsonPipe
  ],
  templateUrl: './bot-ui.html',
  styleUrl: './bot-ui.css',
})
export class BotUi {

  query: string = "";
  response$!: Observable<any> ;
  private http = inject(HttpClient);
  public loadingService = inject(LoadingService);

  askAgent() {
    this.response$ = this.http.get("http://localhost:9999/EBANK-BOT/chat?query=" + this.query,
      {responseType: 'text'});
  }

  askAgentSteam() {
    this.response$ = this.http.get("http://localhost:9999/EBANK-BOT/chat?query=" + this.query,
      {responseType: 'text', observe: 'events', reportProgress: true})
      .pipe(map(event => this.getEventMessage(event)))
  }

  getEventMessage(event: HttpEvent<string>): any {
    switch (event.type) {
      case HttpEventType.Sent:
        return { type: 'Sent' };
      case HttpEventType.UploadProgress:
      case HttpEventType.DownloadProgress:
        //const progress = Math.round(100 * event.loaded / event.total);
        return { type: 'Response', response : (event as HttpDownloadProgressEvent).partialText};
      case HttpEventType.Response:
        return { type: 'Response', response: event.body };
      default:
        return { type: 'Other', data: event };
    }
    }
}

